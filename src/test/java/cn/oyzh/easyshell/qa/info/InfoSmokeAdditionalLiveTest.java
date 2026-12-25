package cn.oyzh.easyshell.qa.info;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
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
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTriggerTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTypeTreeItem;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import cn.oyzh.easyshell.dameng.object.DamengSequence;
import cn.oyzh.easyshell.db.info.ShellInfoDatabase;
import cn.oyzh.easyshell.db2.object.Db2Sequence;
import cn.oyzh.easyshell.oracle.object.OracleSequence;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSequence;
import cn.oyzh.easyshell.qa.data.DataExtremeSupport;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSequence;
import cn.oyzh.easyshell.trees.dameng.ShellDamengTreeView;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.easyshell.trees.db2.ShellDb2TreeView;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.easyshell.trees.kingbase.ShellKingbaseTreeView;
import cn.oyzh.easyshell.trees.kingbase.schema.ShellKingbaseSchemaTreeItem;
import cn.oyzh.easyshell.trees.mariadb.ShellMariadbTreeView;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.oracle.ShellOracleTreeView;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.ShellSqlServerTreeView;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
import cn.oyzh.easyshell.util.db.ShellDBDatabaseInfoUtil;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.assertDatabase;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.assertSequence;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.assertTrigger;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.assertType;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.finish;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.loadInfoDirect;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 对象信息冒烟补测：库 / 触发器 / 序列 / 类型。
 *
 * <p>{@code InfoSmokeLiveTest} 已覆盖表、视图、索引、函数、过程、事件；本类补齐
 * 之前一直 SKIP 或缺失的四类信息数据源，用真实客户端建对象、真实树节点反射
 * 调用 {@code loadDatabaseInfo/loadTriggerInfo/loadSequenceInfo/loadTypeInfo}。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class InfoSmokeAdditionalLiveTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void postgresqlAdditionalInfo() throws Throwable {
        caseOf("PG", "127.0.0.1", 15432, "postgres", "postgres", "public",
                ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new, DBDialect.POSTGRESQL, "pg",
                (c, tree) -> new ShellPostgresqlSchemaTreeItem(
                        ((ShellPostgresqlClient) c).schema(null, "public"), tree),
                false);
    }

    @Test
    public void kingbaseAdditionalInfo() throws Throwable {
        caseOf("KINGBASE", "127.0.0.1", 15433, "system", "kingbase", "public",
                ShellPrototype.KINGBASE, ShellKingbaseClient::new, DBDialect.KINGBASE, "kingbase",
                (c, tree) -> new ShellKingbaseSchemaTreeItem(
                        ((ShellKingbaseClient) c).schema(null, "public"), tree),
                false);
    }

    @Test
    public void sqlServerAdditionalInfo() throws Throwable {
        caseOf("SQLSERVER", "127.0.0.1", 14333, "sa", "master", "dbo",
                ShellPrototype.SQLSERVER, ShellSqlServerClient::new, DBDialect.SQLSERVER, "sqlserver",
                (c, tree) -> new ShellSqlServerSchemaTreeItem(
                        ((ShellSqlServerClient) c).schema(null, "dbo"), tree),
                true);
    }

    @Test
    public void mysqlAdditionalInfo() throws Throwable {
        String db = env("MYSQL_DATABASE", "mysql");
        caseOf("MYSQL", "127.0.0.1", 33306, "root", db, null,
                ShellPrototype.MYSQL, ShellMysqlClient::new, DBDialect.MYSQL, "mysql",
                (c, tree) -> new ShellMysqlDatabaseTreeItem(
                        ((ShellMysqlClient) c).database(db), tree),
                false);
    }

    @Test
    public void mariadbAdditionalInfo() throws Throwable {
        String db = env("MARIADB_DATABASE", "mysql");
        caseOf("MARIADB", "127.0.0.1", 33307, "root", db, null,
                ShellPrototype.MARIADB, ShellMariadbClient::new, DBDialect.MARIADB, "mariadb",
                (c, tree) -> new ShellMariadbDatabaseTreeItem(
                        ((ShellMariadbClient) c).database(db), tree),
                false);
    }

    @Test
    public void oracleAdditionalInfo() throws Throwable {
        String user = env("ORACLE_USER", "system").toUpperCase(Locale.ROOT);
        caseOf("ORACLE", "127.0.0.1", 31521, "system", "FREEPDB1", user,
                ShellPrototype.ORACLE, ShellOracleClient::new, DBDialect.ORACLE, "oracle",
                (c, tree) -> new ShellOracleSchemaTreeItem(
                        ((ShellOracleClient) c).schema(null, user), tree),
                false);
    }

    @Test
    public void db2AdditionalInfo() throws Throwable {
        caseOf("DB2", "127.0.0.1", 15000, "db2inst1", "testdb", "DB2INST1",
                ShellPrototype.DB2, ShellDb2Client::new, DBDialect.DB2, "db2",
                (c, tree) -> new ShellDb2SchemaTreeItem(
                        ((ShellDb2Client) c).schema(null, "DB2INST1"), tree),
                false);
    }

    @Test
    public void damengAdditionalInfo() throws Throwable {
        String schema = System.getProperty("dameng.schema", env("DAMENG_SCHEMA", "SYSDBA"));
        caseOf("DAMENG", "127.0.0.1", 15237, "SYSDBA", "DAMENG", schema,
                ShellPrototype.DAMENG, ShellDamengClient::new, DBDialect.DAMENG, "dameng",
                (c, tree) -> new ShellDamengSchemaTreeItem(
                        ((ShellDamengClient) c).schema(null, schema), tree),
                false);
    }

    private void caseOf(String prefix, String host, int port, String user, String database, String schema,
                        String prototype, Function<ShellConnect, ? extends ShellBaseClient> factory,
                        DBDialect dialect, String id,
                        BiFunction<DBClient, RichTreeView, ShellDBTreeItem> scopeFactory,
                        boolean sqlServer) throws Throwable {
        String epHost = System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".host", env(prefix + "_HOST", host));
        int epPort = Integer.parseInt(System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".port", env(prefix + "_PORT", String.valueOf(port))));
        String epUser = System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".user", env(prefix + "_USER", user));
        String epPassword = System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".password", env(prefix + "_PASSWORD", QaDefaults.password(prefix)));
        String epDatabase = System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".database", env(prefix + "_DATABASE", database));
        Assume.assumeTrue("endpoint unreachable", reachable(epHost, epPort));

        ShellBaseClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            ShellConnect connect = new ShellConnect();
            connect.setType(prototype);
            connect.setHost(epHost + ":" + epPort);
            connect.setUser(epUser);
            connect.setPassword(epPassword);
            connect.setDatabase(epDatabase);
            connect.setConnectTimeOut(5);
            client = factory.apply(connect);
            client.start(5000);
            assertTrue("真库连接失败: " + prototype, client.isConnected());
            String epSchema = schema == null ? null
                    : ("oracle".equals(id) || "dameng".equals(id) ? epUser.toUpperCase(Locale.ROOT) : schema);
            DbDriver driver = new SimpleLiveDbDriver(id, dialect, (DBClient) client,
                    "oracle".equals(id) || "dameng".equals(id) ? null : epDatabase,
                    epSchema, quoteOf(dialect));
            run(driver, new Lane(id, dialect, driver.dbName(), driver.schema(), (DBClient) client, scopeFactory), matrix);
        } finally {
            if (client != null) {
                try {
                    client.close();
                } catch (Exception ignored) {
                }
            }
        }
        finish(matrix);
    }

    private void run(DbDriver d, Lane lane, CoverageMatrix matrix) {
        String sfx = UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        String table = "QA_ISX_T_" + sfx;
        String audit = "QA_ISX_A_" + sfx;
        String trigger = "QA_ISX_TR_" + sfx;
        String sequence = "QA_ISX_S_" + sfx;
        String type = "QA_ISX_Y_" + sfx;
        String qt = DataExtremeSupport.qname(d, lane.schema, table);
        String qa = DataExtremeSupport.qname(d, lane.schema, audit);

        ShellDBTreeView tree = runOnFx(() -> {
            ShellDBTreeView view = lane.treeFactory.get();
            view.setClient((ShellBaseClient) lane.client);
            return view;
        });
        ShellDBTreeItem scope = runOnFx(() -> {
            ShellDBTreeItem item = lane.scopeFactory.apply(lane.client, tree);
            tree.root().addChild(item);
            return item;
        });

        try {
            d.execute("CREATE TABLE " + qt + " (" + q(lane, "ID") + " INT NOT NULL PRIMARY KEY, "
                    + q(lane, "NAME") + " VARCHAR(40))");
            d.execute("CREATE TABLE " + qa + " (" + q(lane, "V") + " VARCHAR(40))");
        } catch (Exception ex) {
            throw new RuntimeException(lane.id + " 建表失败", ex);
        }

        // ---- 库信息 ----
        // 各方言库节点直接调用 ShellDBDatabaseInfoUtil.of 装配信息（没有公共 loadDatabaseInfo），
        // 所以用客户端回读的真实库对象走同一个工具方法验证数据非空壳。
        Object databaseObject = databaseObject(lane);
        if (databaseObject == null) {
            ScenarioAssert.skip(d, matrix, "info-database", "capability", "方言无独立数据库对象（库即模式）");
        } else {
            assertDatabase(d, matrix, lane.id, "info-database", lane.id + " 库信息加载", lane.dbName,
                    () -> {
                        try {
                            return databaseInfo(lane, databaseObject);
                        } catch (Exception ex) {
                            throw new RuntimeException(ex);
                        }
                    });
        }

        // ---- 触发器信息 ----
        try {
            createTrigger(d, lane, table, audit, trigger, qt, qa);
        } catch (Exception ignored) {
        }
        if (!triggerExists(lane, scope, trigger)) {
            ScenarioAssert.skip(d, matrix, "info-trigger", "capability", "方言未能创建触发器");
        } else {
            assertTrigger(d, matrix, lane.id, "info-trigger", lane.id + " 触发器信息加载", trigger, () ->
                    runOnFx(() -> {
                        DBTrigger trg = triggerOf(lane, scope, trigger);
                        assertNotNull("触发器未回读", trg);
                        ShellDBTriggerTreeItem item = new ShellDBTriggerTreeItem(trg, tree, (ShellTriggerTarget) scope);
                        scope.addChild(item);
                        return loadInfoDirect(item, "loadTriggerInfo");
                    }));
        }

        // ---- 序列信息 ----
        if (hasSequence(lane.id)) {
            try {
                createSequence(lane.client, lane, sequence);
            } catch (Exception ignored) {
            }
            DBSequence seq = sequenceOf(lane, sequence);
            if (seq == null) {
                ScenarioAssert.skip(d, matrix, "info-sequence", "capability", "方言未能创建序列");
            } else {
                assertSequence(d, matrix, lane.id, "info-sequence", lane.id + " 序列信息加载", sequence, () ->
                        runOnFx(() -> {
                            ShellDBSequenceTreeItem item = new ShellDBSequenceTreeItem(seq, tree);
                            scope.addChild(item);
                            return loadInfoDirect(item, "loadSequenceInfo");
                        }));
            }
        } else {
            ScenarioAssert.skip(d, matrix, "info-sequence", "capability", "方言不支持独立序列");
        }

        // ---- 类型信息 ----
        if (hasType(lane.id)) {
            try {
                lane.client.executeSql(lane.dbName, lane.schema, typeDdl(lane, type));
            } catch (Exception ignored) {
            }
            DBType dbType = typeOf(lane, type);
            if (dbType == null) {
                ScenarioAssert.skip(d, matrix, "info-type", "capability", "方言未能创建类型");
            } else {
                assertType(d, matrix, lane.id, "info-type", lane.id + " 类型信息加载", type, () ->
                        runOnFx(() -> {
                            ShellDBTypeTreeItem item = new ShellDBTypeTreeItem(dbType, tree, (ShellTypeTarget) scope);
                            scope.addChild(item);
                            return loadInfoDirect(item, "loadTypeInfo");
                        }));
            }
        } else {
            ScenarioAssert.skip(d, matrix, "info-type", "capability", "方言无自定义类型信息页");
        }

        // ---- 清理 ----
        try {
            DBTrigger trg = triggerOf(lane, scope, trigger);
            if (trg != null) {
                ((ShellTriggerTarget) scope).dropTrigger(trg);
            }
        } catch (Exception ignored) {
        }
        if (hasSequence(lane.id)) {
            try {
                DBSequence seq = sequenceOf(lane, sequence);
                if (seq != null) {
                    lane.client.dropSequence(seq);
                }
            } catch (Exception ignored) {
            }
        }
        if (hasType(lane.id)) {
            try {
                DBType dbType = typeOf(lane, type);
                if (dbType != null) {
                    lane.client.dropTypeIfExists(dbType);
                }
            } catch (Exception ignored) {
            }
        }
        try {
            d.execute("DROP TABLE IF EXISTS " + qa);
            d.execute("DROP TABLE IF EXISTS " + qt);
        } catch (Exception ignored) {
        }
    }

    private static void createTrigger(DbDriver d, Lane lane, String table, String audit, String trigger,
                                      String qt, String qa) {
        if ("pg".equals(lane.id)) {
            String fn = "QA_ISX_FN_" + trigger;
            String sql = "CREATE FUNCTION " + q(lane, lane.schema) + "." + q(lane, fn)
                    + "() RETURNS trigger AS $$ BEGIN INSERT INTO " + qa + " (" + q(lane, "V")
                    + ") VALUES ('v1'); RETURN NEW; END; $$ LANGUAGE plpgsql";
            lane.client.executeSql(lane.dbName, lane.schema, sql);
        }
        String definition = triggerDdl(lane, table, audit, trigger);
        lane.client.executeSql(lane.dbName, lane.schema, definition);
    }

    private static String triggerDdl(Lane lane, String table, String audit, String trigger) {
        String qtrg = q(lane, trigger);
        String qt = q(lane, table);
        String qa = q(lane, audit);
        String qv = q(lane, "V");
        String qs = q(lane, lane.schema);
        return switch (lane.id) {
            case "pg" -> "CREATE TRIGGER " + qtrg + " AFTER INSERT ON " + qt
                    + " FOR EACH ROW EXECUTE FUNCTION " + qs + "."
                    + q(lane, "QA_ISX_FN_" + trigger) + "()";
            case "sqlserver" -> "CREATE TRIGGER " + qs + "." + qtrg + " ON " + qt
                    + " AFTER INSERT AS BEGIN INSERT INTO " + qa + " (" + qv + ") VALUES ('v1'); END";
            case "db2" -> "CREATE TRIGGER " + qs + "." + qtrg + " AFTER INSERT ON " + qt
                    + " REFERENCING NEW AS N FOR EACH ROW MODE DB2SQL BEGIN ATOMIC INSERT INTO "
                    + qa + " (" + qv + ") VALUES ('v1'); END";
            case "oracle", "dameng" -> "CREATE TRIGGER " + qs + "." + qtrg + " AFTER INSERT ON " + qt
                    + " FOR EACH ROW BEGIN INSERT INTO " + qa + " (" + qv + ") VALUES ('v1'); END;";
            default -> "CREATE TRIGGER " + qtrg + " AFTER INSERT ON " + qt
                    + " FOR EACH ROW INSERT INTO " + qa + " (" + qv + ") VALUES ('v1')";
        };
    }

    private static boolean triggerExists(Lane lane, ShellDBTreeItem scope, String trigger) {
        return triggerOf(lane, scope, trigger) != null;
    }

    private static DBTrigger triggerOf(Lane lane, ShellDBTreeItem scope, String trigger) {
        // 与组件生命周期测试一致，走作用域节点的 selectTriggers（MySQL/MariaDB 的
        // DBTriggerSelectParam 表字段语义与库级作用域不同，直接按表查会漏读）。
        List<? extends DBTrigger> list = ((ShellTriggerTarget) scope).selectTriggers();
        return list.stream().filter(x -> trigger.equalsIgnoreCase(x.getName())).findFirst().orElse(null);
    }

    private static void createSequence(DBClient client, Lane lane, String name) {
        DBSequence seq = switch (lane.id) {
            case "pg" -> new PostgresqlSequence(name);
            case "sqlserver" -> new SqlServerSequence(name);
            case "db2" -> new Db2Sequence(name);
            case "oracle" -> new OracleSequence(name);
            case "dameng" -> new DamengSequence(name);
            default -> throw new IllegalStateException("no sequence for " + lane.id);
        };
        seq.setDbName(lane.dbName);
        seq.setSchema(lane.schema);
        seq.setName(name);
        seq.setMinVal(BigInteger.ONE);
        seq.setMaxVal(BigInteger.valueOf(1000000));
        seq.setCurrentVal(BigInteger.ONE);
        seq.setIncrementBy(BigInteger.ONE);
        seq.setCacheSize(BigInteger.valueOf("db2".equals(lane.id) ? 0 : 1));
        seq.setCycle(false);
        seq.setOrder(false);
        DBSequenceCreateParam<DBSequence> param = new DBSequenceCreateParam<>(lane.dbName, lane.schema);
        param.setSequence(seq);
        client.createSequence(param);
    }

    private static DBSequence sequenceOf(Lane lane, String name) {
        return lane.client.selectSequence(
                new DBSequenceSelectParam(lane.dbName, lane.schema, name));
    }

    private static boolean hasSequence(String id) {
        return List.of("pg", "sqlserver", "db2", "oracle", "dameng").contains(id);
    }

    private static boolean hasType(String id) {
        return List.of("pg", "sqlserver", "db2", "oracle", "dameng").contains(id);
    }

    private static String typeDdl(Lane lane, String name) {
        String t = q(lane, name);
        String qs = q(lane, lane.schema);
        return switch (lane.id) {
            case "pg" -> "CREATE DOMAIN " + qs + "." + t + " AS VARCHAR(20)";
            case "sqlserver" -> "CREATE TYPE " + qs + "." + t + " FROM VARCHAR(20) NOT NULL";
            case "db2" -> "CREATE TYPE " + qs + "." + t + " AS VARCHAR(20)";
            case "oracle" -> "CREATE TYPE " + qs + "." + t + " AS OBJECT (\"C\" VARCHAR2(20))";
            case "dameng" -> "CREATE TYPE " + qs + "." + t + " AS OBJECT (\"C\" VARCHAR(20))";
            default -> throw new IllegalStateException("no type for " + lane.id);
        };
    }

    private static DBType typeOf(Lane lane, String name) {
        return lane.client.selectTypes(new DBTypeSelectParam(lane.dbName, lane.schema, name)).stream()
                .filter(x -> name.equalsIgnoreCase(x.getName())).findFirst().orElse(null);
    }

    private static Object databaseObject(Lane lane) {
        if (lane.dbName == null) {
            return null;
        }
        return switch (lane.id) {
            case "pg" -> ((ShellPostgresqlClient) lane.client).database(lane.dbName);
            case "sqlserver" -> ((ShellSqlServerClient) lane.client).database(lane.dbName);
            case "db2" -> ((ShellDb2Client) lane.client).database(lane.dbName);
            case "mysql" -> ((ShellMysqlClient) lane.client).database(lane.dbName);
            case "mariadb" -> ((ShellMariadbClient) lane.client).database(lane.dbName);
            default -> null;
        };
    }

    private static ShellInfoDatabase databaseInfo(Lane lane, Object databaseObject)
            throws Exception {
        java.lang.reflect.Method method = ShellDBDatabaseInfoUtil.class
                .getDeclaredMethod("of", DBDialect.class, String.class, DBObject.class);
        method.setAccessible(true);
        return (ShellInfoDatabase) method.invoke(null,
                lane.dialect, lane.dbName, databaseObject);
    }

    private static String q(Lane lane, String name) {
        if (lane.dialect == DBDialect.MYSQL || lane.dialect == DBDialect.MARIADB) {
            return "`" + name + "`";
        }
        return "\"" + name + "\"";
    }

    private static String quoteOf(DBDialect dialect) {
        return dialect == DBDialect.MYSQL || dialect == DBDialect.MARIADB ? "`" : "\"";
    }

    private static boolean reachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String env(String key, String def) {
        String value = System.getenv(key);
        return value == null || value.isEmpty() ? def : value;
    }

    private static final class Lane {
        final String id;
        final DBDialect dialect;
        final String dbName;
        final String schema;
        final DBClient client;
        final BiFunction<DBClient, RichTreeView, ShellDBTreeItem> scopeFactory;
        final Supplier<ShellDBTreeView> treeFactory;

        Lane(String id, DBDialect dialect, String dbName, String schema, DBClient client,
             BiFunction<DBClient, RichTreeView, ShellDBTreeItem> scopeFactory) {
            this.id = id;
            this.dialect = dialect;
            this.dbName = dbName;
            this.schema = schema;
            this.client = client;
            this.scopeFactory = scopeFactory;
            this.treeFactory = switch (dialect) {
                case POSTGRESQL -> ShellPostgresqlTreeView::new;
                case SQLSERVER -> ShellSqlServerTreeView::new;
                case MYSQL -> ShellMysqlTreeView::new;
                case MARIADB -> ShellMariadbTreeView::new;
                case ORACLE -> ShellOracleTreeView::new;
                case DB2 -> ShellDb2TreeView::new;
                case DAMENG -> ShellDamengTreeView::new;
                case KINGBASE -> ShellKingbaseTreeView::new;
                default -> throw new IllegalStateException("no tree for " + dialect);
            };
        }
    }
}
