package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 达梦运行 SQL 文件自引用外键约束回归测试（SREF_CON_TRIG 违反引用约束）。
 *
 * <p>对应用户 00:38 日志中的 {@code -2672: SREF_CON_TRIG134223657_AS line 23}，
 * 堆栈位于 {@code ShellDamengDataRunSqlFileHandler.doBatchInsert}（运行转储 SQL 文件）。
 * 与已修复的数据传输路径不同，运行文件处理器旧实现回放 INSERT 时不禁用自引用约束，
 * 而转储 INSERT 顺序由 {@code SELECT *} 决定（子行可能先于父行），触发语句级内部触发器
 * {@code SREF_CON_TRIG..._AS} 报违反引用约束。</p>
 *
 * <p>修复：首次 INSERT 某表时禁用其自引用外键约束，整个文件执行完毕后统一启用。
 * 本类建一张子行先返回的自引用表，转储成 SQL 文件（结构+数据）后运行到目标库，
 * 验证数据完整且约束恢复 ENABLED。</p>
 *
 * <p>反向验证：去掉运行文件处理器的 disable/restore 包裹，本用例会因 -2672 精确失败；
 * 若只禁用不启用，末尾约束状态断言会精确失败。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class DamengRunSqlSelfRefTest {

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "25237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA001");
    private static final String SCHEMA = "ESDM_RUNSQL_SELFREF";
    private static final String TARGET_SCHEMA = "ESDM_RUNSQL_SELFREF_T";
    private static final String TABLE = "OBJECT_TEST";
    private static final String FK_PARENT = "FK_SELF_PARENT";

    private static ShellDamengClient client;
    private static ShellDataAdapter adapter;
    private static Path workDirectory;
    private static Path dumpFile;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Dameng endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        adapter = ShellDataAdapters.of(client);
        Assume.assumeTrue("Dameng data adapter is not registered", adapter != null);
        workDirectory = Files.createTempDirectory("easyshell-dm-runsql-sref-");
        dropSchema(SCHEMA);
        dropSchema(TARGET_SCHEMA);
        createSchema(SCHEMA);
        prepareFixture();
        // 转储为 SQL 文件（结构+数据），供用例重复运行
        dumpFile = workDirectory.resolve("dump-selfref.sql");
        DBDataDumpHandler dumpHandler = (DBDataDumpHandler) adapter.createDumpHandler(client, SCHEMA);
        dumpHandler.dumpFile(dumpFile.toFile());
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0); // 结构+数据
        dumpHandler.doAction();
        String content = Files.readString(dumpFile);
        assertTrue("转储文件应含自引用表数据 INSERT", content.contains("INSERT INTO " + quoted(TABLE)));
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                dropSchema(SCHEMA);
                dropSchema(TARGET_SCHEMA);
                client.close();
            }
        } catch (Exception ignored) {
        } finally {
            if (workDirectory != null && Files.exists(workDirectory)) {
                try {
                    Files.walk(workDirectory).sorted(java.util.Comparator.reverseOrder())
                            .forEach(path -> path.toFile().delete());
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * 运行转储 SQL 文件：自引用表数据完整落盘，且约束最终恢复 ENABLED。
     */
    @Test
    public void runSqlFileRestoresSelfReferenceConstraints() throws Exception {
        dropSchema(TARGET_SCHEMA);
        createSchema(TARGET_SCHEMA);

        DBDataRunFileHandler runHandler = (DBDataRunFileHandler) adapter.createRunFileHandler(client, TARGET_SCHEMA);
        runHandler.file(dumpFile.toFile());
        runHandler.doAction();

        assertEquals("四行数据都应运行成功",
                "4", client.queryString(null, TARGET_SCHEMA,
                        "SELECT COUNT(*) FROM " + qualifiedTarget(TABLE)));
        assertEquals("父行数据应完整", "ROOT-1",
                client.queryString(null, TARGET_SCHEMA,
                        "SELECT " + quoted("CODE") + " FROM " + qualifiedTarget(TABLE)
                                + " WHERE " + quoted("ID") + " = 1"));
        assertEquals("子行应指向父行", "ROOT-1",
                client.queryString(null, TARGET_SCHEMA,
                        "SELECT " + quoted("PARENT_CODE") + " FROM " + qualifiedTarget(TABLE)
                                + " WHERE " + quoted("ID") + " = 3"));
        assertEquals("自引用外键应恢复 ENABLED",
                "ENABLED", constraintStatus(TARGET_SCHEMA, FK_PARENT));
    }

    // ===== 辅助方法 =====

    private static String constraintStatus(String schema, String name) {
        return client.queryString(null, schema,
                "SELECT STATUS FROM ALL_CONSTRAINTS WHERE OWNER = '" + schema
                        + "' AND CONSTRAINT_NAME = '" + name + "'");
    }

    private static void prepareFixture() throws Exception {
        // 与用户 DEMO.object_test 同构：ID 主键 NOT CLUSTER，NAME 建 CLUSTER INDEX，
        // 使 SELECT * 无 ORDER BY 时按 name 聚集索引返回，CHILD-* < ROOT-*（子行在前）。
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE " + qualifiedSource(TABLE) + " ("
                + quoted("ID") + " INT NOT NULL,"
                + quoted("CODE") + " VARCHAR(32),"
                + quoted("NAME") + " VARCHAR(64),"
                + quoted("PARENT_CODE") + " VARCHAR(32),"
                + "CONSTRAINT " + quoted("PK_OBJ") + " NOT CLUSTER PRIMARY KEY (" + quoted("ID") + "),"
                + "CONSTRAINT " + quoted("UK_OBJ_CODE") + " UNIQUE (" + quoted("CODE") + "))");
        client.executeSqlSimple(null, SCHEMA, "ALTER TABLE " + qualifiedSource(TABLE)
                + " ADD CONSTRAINT " + quoted(FK_PARENT) + " FOREIGN KEY (" + quoted("PARENT_CODE")
                + ") REFERENCES " + qualifiedSource(TABLE) + "(" + quoted("CODE") + ") ON DELETE SET NULL WITH INDEX");
        client.executeSqlSimple(null, SCHEMA, "CREATE CLUSTER INDEX " + quoted("IDX_RUNSQL_NAME")
                + " ON " + qualifiedSource(TABLE) + " (" + quoted("NAME") + ")");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualifiedSource(TABLE)
                + " VALUES (1,'ROOT-1','cc-root-one',NULL)");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualifiedSource(TABLE)
                + " VALUES (2,'ROOT-2','dd-root-two',NULL)");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualifiedSource(TABLE)
                + " VALUES (3,'CHILD-1','aa-child-one','ROOT-1')");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO " + qualifiedSource(TABLE)
                + " VALUES (4,'CHILD-2','bb-child-two','ROOT-2')");
    }

    private static void createSchema(String schema) {
        DamengSchema object = new DamengSchema();
        object.setName(schema);
        client.createSchema(object);
    }

    private static void dropSchema(String schema) {
        try {
            if (client != null && client.existSchema(schema)) {
                client.dropSchema(null, schema);
            }
        } catch (Exception ignored) {
        }
    }

    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDamengClient c = new ShellDamengClient(connect);
        c.start(5000);
        assertTrue(c.isConnected());
        return c;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String qualifiedSource(String name) {
        return quoted(SCHEMA) + "." + quoted(name);
    }

    private static String qualifiedTarget(String name) {
        return quoted(TARGET_SCHEMA) + "." + quoted(name);
    }

    private static String quoted(String name) {
        return "\"" + name + "\"";
    }

    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
