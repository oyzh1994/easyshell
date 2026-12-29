package cn.oyzh.easyshell.firebird;

import cn.oyzh.easyshell.ShellConst;
import cn.oyzh.easyshell.data.firebird.handler.ShellFirebirdDataTransportHandler;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.firebird.ShellFirebirdExecuteResult;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdColumnUtil;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Firebird 数据传输真库回归测试。
 *
 * <p>对应用户日志中函数/过程/序列传输 ClassCastException、触发器传输生成 null DDL 的问题。
 * 使用 {@code docker/firebird/init.sql} 初始化的临时源库，把域、表、视图、函数、过程、触发器、
 * 序列全量传输到全新空库，并回读目标库对象与数据。</p>
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdTransportIntegrationTest {

    private static final String HOST = "127.0.0.1";
    private static final int PORT = 13050;
    private static final String USER = "SYSDBA";
    private static final String PASSWORD = "masterkey";
    private static final String SCHEMA = "SYSDBA";
    private static final String SOURCE_DATABASE = "/firebird/data/easyshell_transport_src.fdb";
    private static final String TARGET_DATABASE = "/firebird/data/easyshell_transport_dst.fdb";

    private static Object manager;
    private static URLClassLoader managerLoader;
    private static ShellFirebirdClient sourceClient;
    private static ShellFirebirdClient targetClient;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Firebird endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellFirebirdColumnUtil.init();
        initManager();
        dropDatabaseQuietly(SOURCE_DATABASE);
        dropDatabaseQuietly(TARGET_DATABASE);
        createDatabase(SOURCE_DATABASE);
        createDatabase(TARGET_DATABASE);
        sourceClient = openClient(SOURCE_DATABASE);
        targetClient = openClient(TARGET_DATABASE);
        Path script = Path.of("docker", "firebird", "init.sql");
        assertTrue("缺少 Firebird init 脚本: " + script, Files.exists(script));
        DBQueryResults<ShellFirebirdExecuteResult> results = sourceClient.executeSql(null, SCHEMA, Files.readString(script));
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        for (ShellFirebirdExecuteResult result : results.getResults()) {
            assertTrue(result.getContent() + " -> " + result.getMsg(), result.isSuccess());
        }
    }

    @AfterClass
    public static void tearDown() {
        if (sourceClient != null) {
            sourceClient.close();
        }
        if (targetClient != null) {
            targetClient.close();
        }
        dropDatabaseQuietly(SOURCE_DATABASE);
        dropDatabaseQuietly(TARGET_DATABASE);
        if (managerLoader != null) {
            try {
                managerLoader.close();
            } catch (Exception ignored) {
                // 关闭类加载器失败不影响测试结论
            }
        }
    }

    @Test
    public void transportAllObjectsToEmptyDatabase() throws Throwable {
        ShellFirebirdDataTransportHandler handler = new ShellFirebirdDataTransportHandler();
        handler.setDataType(0);
        handler.setSourceClient(sourceClient);
        handler.setTargetClient(targetClient);
        handler.setSourceSchema(SCHEMA);
        handler.setTargetSchema(SCHEMA);
        handler.setContinueWithErrors(false);
        handler.setSelectLimit(1000);
        handler.setInsertLimit(1000);
        handler.setTypes(objects("T_CODE", "T_STATUS"));
        handler.setTables(objects("OBJECT_TEST", "TRIGGER_TARGET", "COMPLEX_TYPES"));
        handler.setViews(objects("V_OBJECT_TEST", "V_TRIGGER_TARGET", "V_COMPLEX_TYPES"));
        handler.setFunctions(objects("FN_ADD", "FN_LABEL"));
        handler.setProcedures(objects("SP_NOOP", "SP_RESET_STATUS"));
        handler.setTriggers(objects("TRG_OBJECT_TEST_INSERT", "TRG_OBJECT_TEST_UPDATE"));
        handler.setSequences(objects("SEQ_OBJECT", "SEQ_AUDIT"));
        handler.doAction();

        // 结构对象完整传输
        assertEquals("3", targetClient.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM RDB$RELATIONS WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0 AND RDB$VIEW_BLR IS NULL"));
        assertEquals("3", targetClient.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM RDB$RELATIONS WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0 AND RDB$VIEW_BLR IS NOT NULL"));
        assertEquals("2", targetClient.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM RDB$FUNCTIONS WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0"));
        assertEquals("2", targetClient.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM RDB$PROCEDURES WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0"));
        assertEquals("2", targetClient.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM RDB$TRIGGERS WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0"));
        assertEquals("2", targetClient.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM RDB$GENERATORS WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0"));
        assertEquals("2", targetClient.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM RDB$FIELDS WHERE COALESCE(RDB$SYSTEM_FLAG, 0) = 0 "
                        + "AND RDB$FIELD_NAME IN ('T_CODE', 'T_STATUS')"));

        // 表数据与复杂类型数据完整传输
        assertEquals(sourceClient.queryString(null, SCHEMA, "SELECT COUNT(*) FROM OBJECT_TEST"),
                targetClient.queryString(null, SCHEMA, "SELECT COUNT(*) FROM OBJECT_TEST"));
        assertEquals("4", targetClient.queryString(null, SCHEMA, "SELECT COUNT(*) FROM OBJECT_TEST"));
        assertEquals(sourceClient.queryString(null, SCHEMA, "SELECT COUNT(*) FROM TRIGGER_TARGET"),
                targetClient.queryString(null, SCHEMA, "SELECT COUNT(*) FROM TRIGGER_TARGET"));
        assertEquals("3", targetClient.queryString(null, SCHEMA, "SELECT COUNT(*) FROM COMPLEX_TYPES"));
        assertEquals("1", targetClient.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM COMPLEX_TYPES WHERE C_BOOL = TRUE"));

        // 视图、函数、序列可用，触发器重建后可执行
        assertEquals("4", targetClient.queryString(null, SCHEMA, "SELECT COUNT(*) FROM V_OBJECT_TEST"));
        assertEquals("5", targetClient.queryString(null, SCHEMA, "SELECT FN_ADD(2, 3) FROM RDB$DATABASE"));
        assertEquals("ABC", targetClient.queryString(null, SCHEMA, "SELECT FN_LABEL('abc') FROM RDB$DATABASE"));
        assertEquals("1", targetClient.queryString(null, SCHEMA, "SELECT NEXT VALUE FOR SEQ_OBJECT FROM RDB$DATABASE"));
        targetClient.executeSqlSimple(null, SCHEMA,
                "INSERT INTO OBJECT_TEST (CODE, NAME, STATUS, AMOUNT) VALUES ('TRG-TEST', 'trigger test', 'NEW', 1)");
        String insertedId = targetClient.queryString(null, SCHEMA, "SELECT ID FROM OBJECT_TEST WHERE CODE = 'TRG-TEST'");
        assertEquals("1", targetClient.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM TRIGGER_TARGET WHERE REF_ID = " + insertedId + " AND ACTION = 'INSERT'"));
    }

    private static List<DBDataTransportObject> objects(String... names) {
        List<DBDataTransportObject> list = new ArrayList<>();
        for (String name : names) {
            DBDataTransportObject object = new DBDataTransportObject();
            object.setName(name);
            list.add(object);
        }
        return list;
    }

    private static ShellFirebirdClient openClient(String database) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.FIREBIRD);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(database);
        connect.setConnectTimeOut(5);
        ShellFirebirdClient client = new ShellFirebirdClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    private static void initManager() throws Exception {
        Path driverRoot = Path.of(ShellConst.getDriverPath());
        List<URL> urls = new ArrayList<>();
        if (Files.isDirectory(driverRoot)) {
            try (Stream<Path> stream = Files.walk(driverRoot, 3)) {
                for (Path path : stream.filter(Files::isRegularFile).toList()) {
                    String name = path.getFileName().toString();
                    if (name.startsWith("jaybird-") && name.endsWith(".jar")
                            || name.startsWith("jspecify-") && name.endsWith(".jar")) {
                        urls.add(path.toUri().toURL());
                    }
                }
            }
        }
        Assume.assumeFalse("缺少 Jaybird 驱动", urls.isEmpty());
        managerLoader = new URLClassLoader(urls.toArray(URL[]::new), FirebirdTransportIntegrationTest.class.getClassLoader());
        Class<?> clazz = managerLoader.loadClass("org.firebirdsql.management.FBManager");
        manager = clazz.getConstructor().newInstance();
        invoke("setServer", HOST);
        invoke("setPort", PORT);
        invoke("setUserName", USER);
        invoke("setPassword", PASSWORD);
        invoke("start");
    }

    private static void createDatabase(String database) throws Exception {
        invoke("createDatabase", database, USER, PASSWORD);
    }

    private static void dropDatabaseQuietly(String database) {
        if (manager == null) {
            return;
        }
        try {
            invoke("dropDatabase", database, USER, PASSWORD);
        } catch (Exception ignored) {
            // 临时库不存在时忽略
        }
    }

    private static Object invoke(String name, Object... args) throws Exception {
        Class<?>[] types = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            types[i] = args[i] instanceof Integer ? int.class : args[i].getClass();
        }
        Method method = manager.getClass().getMethod(name, types);
        return method.invoke(manager, args);
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}